package com.shipay.user_api.exception;

public class RoleNotFoundException extends RuntimeException {

    public RoleNotFoundException(Long roleId) {
        super("Role with id " + roleId + " was not found");
    }
}
