package com.utp.homesecure.user.interfaces.rest.resources;

import java.util.Set;

public record SetCameraAccessRequest(Set<Long> cameraIds) {}
