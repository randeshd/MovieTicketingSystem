package com.movieticketing.model;

public class CastMember {

    private String actorName;
    private String roleName;

    public CastMember(String actorName, String roleName) {
        this.actorName = actorName == null ? "" : actorName.trim();
        this.roleName = roleName == null ? "" : roleName.trim();
    }

    public String getActorName() {
        return actorName;
    }

    public String getRoleName() {
        return roleName;
    }

    public String getLine() {
        return actorName + " - " + roleName;
    }
}
