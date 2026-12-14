import Foundation

/// Deterministic Gregorian calendar in UTC so tests don't depend on the
/// machine's time zone.
let utc: Calendar = {
    var c = Calendar(identifier: .gregorian)
    c.timeZone = TimeZone(identifier: "UTC")!
    return c
}()

/// 2026-12-14 at the given UTC time.
func date(_ hour: Int, _ minute: Int, _ second: Int = 0, day: Int = 14) -> Date {
    utc.date(from: DateComponents(year: 2026, month: 12, day: day,
                                  hour: hour, minute: minute, second: second))!
}
