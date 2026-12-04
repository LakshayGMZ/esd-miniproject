package com.esd.project.model.auths;

import com.esd.project.model.ConnectionData;

public record EmailConnectionData(
    String passwordHash
) implements ConnectionData {}
