package com.excellia.wallet.controller;

import com.excellia.wallet.entity.HistoricalProfile;
import com.excellia.wallet.repository.HistoricalProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/historical")
@RequiredArgsConstructor
public class HistoricalProfileController {

    private final HistoricalProfileRepository repository;

    @GetMapping("/profiles")
    public ResponseEntity<Page<HistoricalProfile>> getProfiles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(repository.findAll(PageRequest.of(page, size)));
    }

    @GetMapping("/profiles/profil/{profil}")
    public ResponseEntity<List<HistoricalProfile>> getProfilesByProfil(@PathVariable String profil) {
        return ResponseEntity.ok(repository.findByProfil(profil));
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        long total = repository.count();
        List<Object[]> profilCounts = repository.countByProfil();
        
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : profilCounts) {
            counts.put((String) row[0], (Long) row[1]);
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("total", total);
        response.put("byProfil", counts);
        
        return ResponseEntity.ok(response);
    }
}