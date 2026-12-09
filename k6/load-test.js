import http from "k6/http";
import encoding from "k6/encoding";
import { check, sleep } from "k6";
import { Rate, Trend } from "k6/metrics";

// Run as: k6 run k6/load-test.js
//         k6 run -e BASE_URL=http://localhost:8080 -e VUS=20 -e DURATION=30s k6/load-test.js
//
// Exercises the real end-to-end flow validated manually against this stack:
//   signup -> login -> access a protected resource via the gateway -> logout
//   -> confirm the now-blacklisted access token is rejected.
//
// Every request in every step goes through gateway-service on BASE_URL — this
// benchmarks the gateway + auth-service + user-service + Redis + Postgres path
// together, not any one service in isolation. See the README "Benchmark
// results" section for what a single-machine docker-compose run does and does
// not tell you about production behaviour.

const BASE_URL = __ENV.BASE_URL || "http://localhost:8080";
const VUS = Number(__ENV.VUS || 20);
const DURATION = __ENV.DURATION || "30s";

const signupSuccessRate = new Rate("signup_success_rate");
const loginSuccessRate = new Rate("login_success_rate");
const profileAccessRate = new Rate("profile_access_rate");
const logoutSuccessRate = new Rate("logout_success_rate");
const blacklistRejectedRate = new Rate("blacklist_rejected_rate");
const fullFlowLatency = new Trend("full_flow_latency", true);

export const options = {
  scenarios: {
    signup_login_access_logout: {
      executor: "ramping-vus",
      startVUs: 0,
      stages: [
        { duration: "10s", target: VUS }, // ramp up
        { duration: DURATION, target: VUS }, // hold
        { duration: "10s", target: 0 }, // ramp down
      ],
      gracefulRampDown: "10s",
    },
  },
  thresholds: {
    http_req_failed: ["rate<0.05"],
    http_req_duration: ["p(95)<2000"],
    signup_success_rate: ["rate>0.95"],
    login_success_rate: ["rate>0.95"],
    blacklist_rejected_rate: ["rate>0.95"],
  },
};

// Decodes the JWT payload (base64url, unverified — we only need the `sub`
// claim to call GET /api/users/{userId}/profile and to set the X-User-Id
// header the logout endpoint requires) without pulling in a JWT library.
function decodeJwtSubject(jwt) {
  const payloadSegment = jwt.split(".")[1];
  const json = encoding.b64decode(payloadSegment, "rawurl", "s");
  return JSON.parse(json).sub;
}

export default function () {
  const flowStart = Date.now();
  const uniqueId = `${__VU}-${__ITER}-${Date.now()}`;
  const email = `loadtest-${uniqueId}@example.com`;
  const password = "LoadTest!1234";

  // 1. Signup
  const signupRes = http.post(
    `${BASE_URL}/api/auth/signup`,
    JSON.stringify({
      email,
      password,
      firstName: "Load",
      lastName: "Test",
    }),
    { headers: { "Content-Type": "application/json" }, tags: { step: "signup" } }
  );
  const signupOk = check(signupRes, {
    "signup status is 201": (r) => r.status === 201,
  });
  signupSuccessRate.add(signupOk);
  if (!signupOk) {
    sleep(1);
    return;
  }

  // 2. Login (separate call from signup, as a real client would do)
  const loginRes = http.post(
    `${BASE_URL}/api/auth/login`,
    JSON.stringify({ email, password }),
    { headers: { "Content-Type": "application/json" }, tags: { step: "login" } }
  );
  const loginOk = check(loginRes, {
    "login status is 200": (r) => r.status === 200,
    "login returns accessToken": (r) => !!JSON.parse(r.body).accessToken,
  });
  loginSuccessRate.add(loginOk);
  if (!loginOk) {
    sleep(1);
    return;
  }

  const accessToken = JSON.parse(loginRes.body).accessToken;
  const userId = decodeJwtSubject(accessToken);
  const authHeaders = { Authorization: `Bearer ${accessToken}` };

  // 3. Access a protected resource via the gateway (JwtAuthFilter validates
  // the token + Redis blacklist check, then forwards to user-service).
  // user-service creates the profile asynchronously off the user.created
  // Kafka event, so a short retry loop tolerates that real propagation lag
  // instead of masking it as a failure on the first attempt.
  let profileRes;
  let profileOk = false;
  for (let attempt = 0; attempt < 5; attempt++) {
    profileRes = http.get(`${BASE_URL}/api/users/${userId}/profile`, {
      headers: authHeaders,
      tags: { step: "profile_access" },
    });
    if (profileRes.status === 200) {
      profileOk = true;
      break;
    }
    sleep(0.5);
  }
  profileAccessRate.add(
    check(profileRes, { "profile access eventually status 200": () => profileOk })
  );

  // 4. Logout — blacklists the access token in Redis.
  const logoutRes = http.post(`${BASE_URL}/api/auth/logout`, null, {
    headers: { ...authHeaders, "X-User-Id": userId },
    tags: { step: "logout" },
  });
  const logoutOk = check(logoutRes, {
    "logout status is 204": (r) => r.status === 204,
  });
  logoutSuccessRate.add(logoutOk);

  // 5. Confirm the blacklisted token is now rejected by the gateway. A 401
  // here is the correct, intended outcome, not an error — tell k6's
  // http_req_failed metric that explicitly, so it measures real failures
  // rather than this deliberate negative check.
  const rejectedRes = http.get(`${BASE_URL}/api/users/${userId}/profile`, {
    headers: authHeaders,
    tags: { step: "post_logout_access" },
    responseCallback: http.expectedStatuses(401),
  });
  blacklistRejectedRate.add(
    check(rejectedRes, {
      "blacklisted token rejected with 401": (r) => r.status === 401,
    })
  );

  fullFlowLatency.add(Date.now() - flowStart);

  sleep(0.3);
}
