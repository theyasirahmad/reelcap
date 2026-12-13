import Foundation

/// Calendar-day key, e.g. "2026-12-14", in the calendar's time zone.
public enum DayKey {
    public static func key(for date: Date = Date(), calendar: Calendar = .current) -> String {
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        return String(format: "%04d-%02d-%02d", c.year ?? 0, c.month ?? 0, c.day ?? 0)
    }
}
