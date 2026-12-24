// a floating point literal is the nearest value of its type: of f32 with the
// suffix f32, of f64 with the suffix f64, and of either one without a suffix
// (its type is inferred, while the analysis does not infer it)

#[allow(overflowing_literals)]
fn main() {
    let a: f64 = 16777217.0; // 16777217, exact in f64
    let b = 16777217.0f32; // 16777216, the nearest f32
    let c = 16777217.0_f64; // 16777217
    let d = -16777217.0; // -16777217
    let e: f64 = 1e300; // beyond the largest f32
    let f = 0.1; // between 0 and 1
    // out of the range of f64 (denied by default): infinity
    let g: f64 = 1e400;
    let s = 16777216.0 + 1.0; // 16777217
    let mut t = 0;
    if a == s {
        t = 1;
    }
    let r = 1;
}
