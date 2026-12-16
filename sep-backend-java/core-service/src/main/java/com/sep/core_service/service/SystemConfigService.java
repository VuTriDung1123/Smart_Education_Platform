package com.sep.core_service.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sep.core_service.entity.SystemConfig;
import com.sep.core_service.repository.SystemConfigRepository;

@Service
public class SystemConfigService {

    public static final String KEY_AI_SUGGESTION = "aiSuggestion";
    public static final String KEY_PLAGIARISM_CHECK = "plagiarismCheck";
    public static final String KEY_AUTO_EMAIL = "autoEmail";
    public static final String KEY_MAINTENANCE_MODE = "maintenanceMode";

    @Autowired private SystemConfigRepository configRepository;

    public boolean getBoolean(String key, boolean defaultValue) {
        return configRepository.findById(key)
                .map(cfg -> Boolean.parseBoolean(cfg.getConfigValue()))
                .orElse(defaultValue);
    }

    public Map<String, Boolean> getAllSwitches() {
        Map<String, Boolean> map = new LinkedHashMap<>();
        map.put(KEY_AI_SUGGESTION, getBoolean(KEY_AI_SUGGESTION, true));
        map.put(KEY_PLAGIARISM_CHECK, getBoolean(KEY_PLAGIARISM_CHECK, false));
        map.put(KEY_AUTO_EMAIL, getBoolean(KEY_AUTO_EMAIL, true));
        map.put(KEY_MAINTENANCE_MODE, getBoolean(KEY_MAINTENANCE_MODE, false));
        return map;
    }

    @Transactional
    public Map<String, Boolean> updateSwitches(Map<String, Boolean> updates) {
        if (updates != null) {
            for (Map.Entry<String, Boolean> entry : updates.entrySet()) {
                if (entry.getKey() == null || entry.getValue() == null) continue;
                String key = entry.getKey().trim();
                SystemConfig cfg = configRepository.findById(key).orElseGet(() -> {
                    SystemConfig c = new SystemConfig();
                    c.setConfigKey(key);
                    return c;
                });
                cfg.setConfigValue(String.valueOf(entry.getValue()));
                configRepository.save(cfg);
            }
        }
        return getAllSwitches();
    }

    @Transactional
    public void ensureDefault(String key, String value, String description) {
        if (!configRepository.existsById(key)) {
            SystemConfig cfg = new SystemConfig();
            cfg.setConfigKey(key);
            cfg.setConfigValue(value);
            cfg.setDescription(description);
            configRepository.save(cfg);
        }
    }
}
