// the results of the operations on floating point values, and the conversions
// to them, are rounded to the nearest values of their types (e.g., 1e16 + 1.0
// is 1e16 with f64), and a literal without a suffix is an f32 or an f64

fn main() {
    let x = 10000000000000000.0f64;
    let a = x + 1.0; // 1e16, as 1e16 + 1 is not an f64
    let mut t = 0;
    if a == x {
        t = 1;
    }
    let y = 16777216.0f32;
    let b = y + 1.0; // 16777216, as 16777217 is not an f32
    let mut u = 0;
    if b == y {
        u = 1;
    }
    let z: f32 = 16777217.0; // 16777216, the nearest f32
    let mut v = 0;
    if z == y {
        v = 1;
    }
    let c = 16777217 as f32; // 16777216
    let d = 9007199254740993i64 as f64; // 9007199254740992
    let e = 2.5 + 1.0; // 3.5: the small values are not changed
    let r = 1;
}
