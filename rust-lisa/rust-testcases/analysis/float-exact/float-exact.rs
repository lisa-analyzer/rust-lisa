// the floating point values are exact (e.g., 0.5), and the results of their
// operations are rounded outward to the values of their types

fn main() {
    let h = 0.5f64;
    let a = 7.0 / h; // 14
    let b = 7.5f64 % 2.0; // 1.5
    let c = -h; // -0.5
    let x = 2.5f64;
    let d = x as i32; // 2
    let e = c as i32; // 0
    let f = 0.1f64 + 0.2; // 0.30000000000000004
    let g = 1.0f64 / 3.0; // 0.3333333333333333
    let mut t = 0;
    if h < 0.5 {
        t = 1; // unreachable
    }
    let mut u = 0;
    if h > 0.25 {
        u = 1;
    } else {
        u = 2; // unreachable
    }
    let mut v = 0;
    if f == 0.3 {
        v = 1; // unreachable, while the analysis reaches it
    }
    let r = 1;
}
