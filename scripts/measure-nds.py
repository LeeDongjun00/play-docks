"""Sample presentation timing and battery temperature during a foreground DS session."""

import argparse
import csv
import re
import subprocess
import time


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--serial", required=True)
    parser.add_argument("--package", default="dev.playdock")
    parser.add_argument("--minutes", default=30, type=int)
    parser.add_argument("--output", required=True)
    args = parser.parse_args()

    def shell(*cmd):
        return subprocess.check_output([args.adb, "-s", args.serial, "shell", *cmd],
                                       encoding="utf-8", errors="replace", timeout=15)

    activity = args.package + "/me.magnum.melonds.ui.emulator.EmulatorActivity"
    started = time.monotonic()
    last_presented = 0
    with open(args.output, "x", newline="", encoding="utf-8") as stream:
        writer = csv.writer(stream)
        writer.writerow(["seconds", "foreground", "intervals", "present_p50_ms",
                         "present_p95_ms", "battery_c", "thermal_status"])
        for tick in range(args.minutes * 2 + 1):
            time.sleep(max(0, started + tick * 30 - time.monotonic()))
            foreground = any(activity in line and "topResumedActivity=" in line
                             for line in shell("dumpsys", "activity", "activities").splitlines())
            layers = shell("dumpsys", "SurfaceFlinger", "--list")
            match = re.search(r"([^{}\n]*?SurfaceView\[" + re.escape(activity)
                              + r"\]\(BLAST\)#\d+)", layers)
            intervals = []
            if foreground and match:
                raw = shell("dumpsys", "SurfaceFlinger", "--latency", "'" + match[1].strip() + "'")
                timestamps = sorted({int(row.split()[1]) for row in raw.splitlines()
                                     if len(row.split()) == 3 and row.split()[1].isdigit()
                                     and last_presented < int(row.split()[1]) < 2**63 - 1})
                intervals = sorted((b - a) / 1e6 for a, b in zip(timestamps, timestamps[1:]))
                if timestamps:
                    last_presented = timestamps[-1]
            battery = re.search(r"temperature:\s*(\d+)", shell("dumpsys", "battery"))
            thermal = re.search(r"Thermal Status:\s*(\d+)", shell("dumpsys", "thermalservice"))
            writer.writerow([round(time.monotonic() - started, 1), int(foreground), len(intervals),
                             round(intervals[len(intervals) // 2], 2) if intervals else "",
                             round(intervals[int((len(intervals) - 1) * .95)], 2) if intervals else "",
                             int(battery[1]) / 10 if battery else "", thermal[1] if thermal else ""])
            stream.flush()


if __name__ == "__main__":
    main()
