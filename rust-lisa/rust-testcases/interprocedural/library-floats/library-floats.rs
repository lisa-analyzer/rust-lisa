// methods of the floating point numbers (NaN is not modeled, and a value is
// bounded by integers: -1.5 is between -2 and -1)

use std::process;

fn pick(k: i32) -> f64 {
    let mut v = -1.5;
    if k > 0 {
        v = 4.0;
    }
    v
}

fn main() {
    let v = pick(process::id() as i32); // -1.5 or 4.0
    let a = v.abs(); // 1.5 or 4.0
    let b = v.max(0.0); // 0.0 or 4.0
    let c = v.min(0.0); // -1.5 or 0.0
    let d = f64::abs(-4.0); // 4.0
    let y: f32 = -3.0;
    let e = y.abs(); // 3.0
    let r = &v;
    let f = r.abs(); // 1.5 or 4.0
}
