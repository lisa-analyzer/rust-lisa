// a floating point literal without a suffix has the type that Rust infers for
// it from the declared type, the other operand, the parameter or the assigned
// place, and otherwise it is an f32 or an f64

fn half(x: f64) -> f64 {
    x / 2.0
}

fn main() {
    let a: f64 = 16777217.0; // 16777217
    let b: f32 = 16777217.0; // 16777216, between the nearest f32 values here
    let c: f64 = -16777217.0; // -16777217
    let d: f64 = 16777216.0 + 1.0; // 16777217
    let z = 2.0f64;
    let g = z * 16777217.0; // 33554434
    let mut w = 0;
    if 16777217.0 == a {
        w = 1;
    }
    let p = half(16777217.0); // 8388608.5
    let mut q: f64 = 0.0;
    q = 16777217.0; // 16777217
    let s = 16777217.0; // 16777217, an f32 or an f64 here
    let r = 1;
}
