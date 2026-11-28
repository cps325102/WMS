package com.example.wms.service;

import com.example.wms.storage.DataStorage;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * 出库批次策略配置。
 *
 * 三种模式的拣货语义（比较器集中在本类，出库执行与 PDA 拣货共用）：
 * - strict 严格先进先出：按批次号升序扣减，先入库的批次必须先出，满足追溯合规要求；
 * - loose  拣货效率优先：优先扣可用量大的批次，减少拣货次数与动线，同量再按批次升序；
 * - fefo   先到期先出：按效期升序扣减，无效期批次排最后，适用于有保质期的物料。
 */
@Service
public class FifoConfigService {
    private final DataStorage storage;
    public FifoConfigService(DataStorage storage) { this.storage = storage; }

    public Map<String, Object> getActiveConfig() {
        List<Map<String, Object>> configs = storage.findAllFifoConfigs();
        return configs.stream().filter(c -> "Y".equals(c.get("active"))).findFirst()
                .orElseGet(() -> {
                    Map<String, Object> def = new LinkedHashMap<>();
                    def.put("id", 0L);
                    def.put("mode", "loose");
                    def.put("active", "Y");
                    return def;
                });
    }

    public Map<String, Object> switchMode(String mode) {
        if (!List.of("strict", "loose", "fefo").contains(mode)) {
            throw new RuntimeException("模式必须为 strict、loose 或 fefo");
        }
        for (Map<String, Object> cfg : storage.findAllFifoConfigs()) {
            cfg.put("active", "N");
            storage.saveFifoConfig(cfg);
        }
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("mode", mode);
        config.put("active", "Y");
        return storage.saveFifoConfig(config);
    }

    public boolean isStrictMode() {
        return "strict".equals(getActiveConfig().get("mode"));
    }

    public List<Map<String, Object>> listAll() {
        return storage.findAllFifoConfigs();
    }

    public Map<String, Object> updateConfig(Long id, Map<String, Object> body) {
        Map<String, Object> config = storage.findFifoConfigById(id);
        if (config == null) throw new RuntimeException("FIFO配置不存在");
        if (body.containsKey("mode")) config.put("mode", body.get("mode"));
        if (body.containsKey("active")) config.put("active", body.get("active"));
        return storage.saveFifoConfig(config);
    }

    /**
     * 当前策略下库存记录的扣减顺序比较器。
     * 输入是 DataStorage 查询出的库存行（含 qty/frozenQty/batchNo/expiryDate），
     * 出库执行、拣货指引、PDA 拣货任务共用，保证各处口径一致。
     */
    public Comparator<Map<String, Object>> inventoryComparator() {
        String mode = String.valueOf(getActiveConfig().get("mode"));
        if ("fefo".equals(mode)) {
            return (a, b) -> {
                String ea = str(a.get("expiryDate"));
                String eb = str(b.get("expiryDate"));
                if (ea.isEmpty() && eb.isEmpty()) return batchRank(a).compareTo(batchRank(b));
                if (ea.isEmpty()) return 1;
                if (eb.isEmpty()) return -1;
                int c = ea.compareTo(eb);
                return c != 0 ? c : batchRank(a).compareTo(batchRank(b));
            };
        }
        if ("loose".equals(mode)) {
            return (a, b) -> {
                int c = available(b).compareTo(available(a));
                return c != 0 ? c : batchRank(a).compareTo(batchRank(b));
            };
        }
        return (a, b) -> batchRank(a).compareTo(batchRank(b));
    }

    /** 当前生效的策略名。 */
    public String activeMode() {
        return String.valueOf(getActiveConfig().get("mode"));
    }

    private String str(Object v) {
        return v == null ? "" : v.toString();
    }

    /** 批次号排序键：空批次号视为最大（排最后）。 */
    private String batchRank(Map<String, Object> inv) {
        String s = str(inv.get("batchNo"));
        return s.isEmpty() ? "￿￿￿" : s;
    }

    /** 可用量 = 库存量 - 封存量。 */
    private BigDecimal available(Map<String, Object> inv) {
        return toBigDecimal(inv.get("qty")).subtract(toBigDecimal(inv.get("frozenQty"))).max(BigDecimal.ZERO);
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
