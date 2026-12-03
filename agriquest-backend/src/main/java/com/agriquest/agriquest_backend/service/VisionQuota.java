package com.agriquest.agriquest_backend.service;

import java.util.ArrayDeque;
import org.springframework.stereotype.Component;

@Component
public class VisionQuota {
    private record Submission(long user,String captureId,long time) {}
    private final ArrayDeque<Submission> recent = new ArrayDeque<>();

    public synchronized boolean reserve(long user,String captureId) {
        long now = System.currentTimeMillis();
        while (!recent.isEmpty() && recent.peek().time() <= now-60000) recent.remove();
        if (recent.stream().anyMatch(s -> s.user()==user && s.captureId().equals(captureId))) return false;
        if (recent.size() >= 12 || recent.stream().filter(s -> s.user()==user).count() >= 3) return false;
        recent.add(new Submission(user,captureId,now));
        return true;
    }
}
