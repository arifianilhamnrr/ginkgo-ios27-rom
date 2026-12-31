use std::fs;
use std::path::Path;
use std::process::Command;
use std::thread;
use std::time::Duration;

/// Thermal thresholds in millidegrees Celsius tuned for Qualcomm Snapdragon 665 (SM6125 / Adreno 610).
const TEMP_WARM_MC: i32 = 40_000; // 40.0°C -> gently cap blur radius
const TEMP_HOT_MC: i32 = 45_000;  // 45.0°C -> disable SurfaceFlinger blur until cool
const POLL_INTERVAL_SECS: u64 = 5;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum BlurThermalState {
    /// Normal thermals: honor user's configured Real-Time Blur & radius.
    Normal,
    /// Warm SoC: cap GPU blur radius to 10dp to maintain 60fps on Adreno 610.
    WarmCapRadius(u8),
    /// Hot SoC: temporarily disable GPU blur to prevent frame drops and thermal throttling.
    HotDisableBlur,
}

/// Pure policy function mapping peak SoC temperature (milli-Celsius) to Liquid Glass GPU blur budget.
pub fn decide_blur_policy(temp_mc: i32, user_blur_enabled: bool, user_radius_dp: u8) -> BlurThermalState {
    if !user_blur_enabled {
        return BlurThermalState::HotDisableBlur;
    }
    if temp_mc >= TEMP_HOT_MC {
        BlurThermalState::HotDisableBlur
    } else if temp_mc >= TEMP_WARM_MC {
        BlurThermalState::WarmCapRadius(user_radius_dp.min(10))
    } else {
        BlurThermalState::Normal
    }
}

fn read_peak_soc_temp_mc(thermal_root: &Path) -> Option<i32> {
    let entries = fs::read_dir(thermal_root).ok()?;
    let mut peak: Option<i32> = None;

    for entry in entries.flatten() {
        let name = entry.file_name();
        if !name.to_string_lossy().starts_with("thermal_zone") {
            continue;
        }
        let temp_path = entry.path().join("temp");
        if let Ok(raw) = fs::read_to_string(temp_path) {
            if let Ok(val) = raw.trim().parse::<i32>() {
                // Filter out invalid sensor values (e.g. negative or > 110°C)
                if (10_000..=110_000).contains(&val) {
                    peak = Some(peak.map_or(val, |p| p.max(val)));
                }
            }
        }
    }
    peak
}

fn set_android_prop(key: &str, value: &str) {
    let _ = Command::new("/system/bin/setprop").args([key, value]).status();
}

fn get_android_prop(key: &str, default_val: &str) -> String {
    Command::new("/system/bin/getprop")
        .arg(key)
        .output()
        .ok()
        .and_then(|o| String::from_utf8(o.stdout).ok())
        .map(|s| s.trim().to_string())
        .filter(|s| !s.is_empty())
        .unwrap_or_else(|| default_val.to_string())
}

fn main() {
    let thermal_root = Path::new("/sys/class/thermal");
    let mut last_state: Option<BlurThermalState> = None;

    loop {
        let user_blur = get_android_prop("persist.glass27.blur_enabled", "1") == "1";
        let user_radius: u8 = get_android_prop("persist.glass27.blur_radius_dp", "16")
            .parse()
            .unwrap_or(16);

        let peak_temp = read_peak_soc_temp_mc(thermal_root).unwrap_or(34_000);
        let next_state = decide_blur_policy(peak_temp, user_blur, user_radius);

        if Some(next_state) != last_state {
            match next_state {
                BlurThermalState::Normal => {
                    set_android_prop("persist.sys.sf.disable_blurs", "0");
                    set_android_prop("sys.glass27.effective_blur_dp", &user_radius.to_string());
                }
                BlurThermalState::WarmCapRadius(capped) => {
                    set_android_prop("persist.sys.sf.disable_blurs", "0");
                    set_android_prop("sys.glass27.effective_blur_dp", &capped.to_string());
                }
                BlurThermalState::HotDisableBlur => {
                    set_android_prop("persist.sys.sf.disable_blurs", "1");
                    set_android_prop("sys.glass27.effective_blur_dp", "0");
                }
            }
            last_state = Some(next_state);
        }

        thread::sleep(Duration::from_secs(POLL_INTERVAL_SECS));
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn honors_normal_blur_when_cool() {
        assert_eq!(decide_blur_policy(35_000, true, 18), BlurThermalState::Normal);
    }

    #[test]
    fn caps_blur_radius_when_warm() {
        assert_eq!(decide_blur_policy(42_500, true, 18), BlurThermalState::WarmCapRadius(10));
        assert_eq!(decide_blur_policy(41_000, true, 8), BlurThermalState::WarmCapRadius(8));
    }

    #[test]
    fn disables_blur_when_hot_or_user_off() {
        assert_eq!(decide_blur_policy(46_000, true, 16), BlurThermalState::HotDisableBlur);
        assert_eq!(decide_blur_policy(30_000, false, 16), BlurThermalState::HotDisableBlur);
    }
}
