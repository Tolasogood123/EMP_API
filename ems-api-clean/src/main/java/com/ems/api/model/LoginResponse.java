package com.ems.api.model;

public class LoginResponse {
    private String token;
    private String username;
    private String role;
    private int    userId;
    private long   expiresIn = 86400; // 24 hours in seconds

    public LoginResponse() {}

    public LoginResponse(String token, String username, String role, int userId) {
        this.token    = token;
        this.username = username;
        this.role     = role;
        this.userId   = userId;
    }

    public String getToken()    { return token; }
    public String getUsername() { return username; }
    public String getRole()     { return role; }
    public int    getUserId()   { return userId; }
    public long   getExpiresIn(){ return expiresIn; }

    public void setToken(String token)       { this.token = token; }
    public void setUsername(String username) { this.username = username; }
    public void setRole(String role)         { this.role = role; }
    public void setUserId(int userId)        { this.userId = userId; }
}
