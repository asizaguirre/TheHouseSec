package com.thehousesec.discovery.model;
/** Optional per-scan overrides. Password travels in the POST body, never in the URL/logs. */
public record ScanRequest(String subnet, String username, String password) {}
