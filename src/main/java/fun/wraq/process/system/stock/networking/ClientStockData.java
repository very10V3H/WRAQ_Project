/** AI-Generated, 2026-05-17 */
package fun.wraq.process.system.stock.networking;

import fun.wraq.process.system.stock.StockIndex;
import fun.wraq.process.system.stock.StockKLineData;
import fun.wraq.process.system.stock.StockPosition;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ClientStockData {
    public static boolean marketPaused = false;
    public static final Map<StockIndex, PriceEntry> priceCache = new EnumMap<>(StockIndex.class);
    public static final List<StockPosition> positions = new ArrayList<>();

    private record Chart(int index, int scale) {}
    private static final Map<Chart, List<StockKLineData>> charts = new java.util.HashMap<>();

    static {
        for (StockIndex index : StockIndex.values()) priceCache.put(index, new PriceEntry());
    }

    public static void updateKLineData(int indexOrdinal, int scale, List<StockKLineData> data) {
        if (indexOrdinal < 0 || indexOrdinal >= StockIndex.values().length || scale < 0 || scale > 2) return;
        charts.put(new Chart(indexOrdinal, scale), data.stream()
                .filter(bar -> Double.isFinite(bar.getClose()) && bar.getClose() > 0).toList());
    }

    // null means no response yet, an empty list means the provider returned no bars.
    public static List<StockKLineData> chart(int index, int scale) {
        return charts.get(new Chart(index, scale));
    }

    public static void clearCharts() {
        charts.clear();
    }

    public static class PriceEntry {
        public double price = 0;
        public double changePercent = 0;
        public boolean available = false;
    }
}
