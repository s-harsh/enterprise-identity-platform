package com.harsh.policy.grpc;

import com.harsh.policy.proto.CheckPermissionRequest;
import com.harsh.policy.proto.CheckPermissionResponse;
import com.harsh.policy.proto.GetPermissionsRequest;
import com.harsh.policy.proto.GetRolesRequest;
import com.harsh.policy.proto.PermissionsResponse;
import com.harsh.policy.proto.PolicyServiceGrpc;
import com.harsh.policy.proto.RolesResponse;
import com.harsh.policy.service.RbacService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class PolicyGrpcService extends PolicyServiceGrpc.PolicyServiceImplBase {

    private final RbacService rbacService;

    @Override
    public void checkPermission(CheckPermissionRequest request,
                                StreamObserver<CheckPermissionResponse> responseObserver) {
        try {
            UUID userId = UUID.fromString(request.getUserId());
            boolean allowed = rbacService.checkPermission(userId, request.getResource(), request.getAction());

            CheckPermissionResponse response = CheckPermissionResponse.newBuilder()
                    .setAllowed(allowed)
                    .setReason(allowed ? "Permitted" : "Insufficient permissions")
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.debug("checkPermission: userId={} resource={} action={} -> {}",
                    userId, request.getResource(), request.getAction(), allowed);

        } catch (IllegalArgumentException e) {
            log.warn("Invalid userId in checkPermission request: {}", request.getUserId());
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("Invalid userId: " + e.getMessage())
                            .asRuntimeException());
        } catch (Exception e) {
            log.error("Error in checkPermission for user {}: {}", request.getUserId(), e.getMessage(), e);
            responseObserver.onError(
                    Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void getRolesForUser(GetRolesRequest request,
                                StreamObserver<RolesResponse> responseObserver) {
        try {
            UUID userId = UUID.fromString(request.getUserId());
            List<String> roles = rbacService.getRolesForUser(userId);

            RolesResponse response = RolesResponse.newBuilder()
                    .addAllRoles(roles)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.debug("getRolesForUser: userId={} -> {} roles", userId, roles.size());

        } catch (IllegalArgumentException e) {
            log.warn("Invalid userId in getRolesForUser request: {}", request.getUserId());
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("Invalid userId: " + e.getMessage())
                            .asRuntimeException());
        } catch (Exception e) {
            log.error("Error in getRolesForUser for user {}: {}", request.getUserId(), e.getMessage(), e);
            responseObserver.onError(
                    Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void getPermissionsForUser(GetPermissionsRequest request,
                                      StreamObserver<PermissionsResponse> responseObserver) {
        try {
            UUID userId = UUID.fromString(request.getUserId());
            Set<String> perms = rbacService.getPermissionsForUser(userId);

            PermissionsResponse response = PermissionsResponse.newBuilder()
                    .addAllPermissions(new ArrayList<>(perms))
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.debug("getPermissionsForUser: userId={} -> {} permissions", userId, perms.size());

        } catch (IllegalArgumentException e) {
            log.warn("Invalid userId in getPermissionsForUser request: {}", request.getUserId());
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("Invalid userId: " + e.getMessage())
                            .asRuntimeException());
        } catch (Exception e) {
            log.error("Error in getPermissionsForUser for user {}: {}", request.getUserId(), e.getMessage(), e);
            responseObserver.onError(
                    Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }
}
