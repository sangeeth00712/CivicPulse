package com.civicpulse.evidence;

import org.springframework.core.io.Resource;

public interface StorageService {
    void store(Long issueId, String storedFilename, byte[] content);
    Resource loadAsResource(Long issueId, String storedFilename);
}
