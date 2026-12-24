// the integer divisions are rounded toward zero, and a division by zero makes
// the program panic

use std::process;

fn main() {
    let c = process::id() as i32;
    let x: i32 = 7;
    let y: i32 = -7;
    let a = x / 2; // 3
    let b = y / 2; // -3
    let d = x / -2; // -3
    let e = 7 / 2; // 3
    let u = 7 as u8;
    let l = u / 2; // 3
    let mut n: i32 = -9;
    if c > 2 {
        n = 6;
    }
    let f = n / 4; // -2 or 1
    let mut k: i32 = 0;
    if c > 0 {
        k = 5;
    }
    // the division panics with k = 0
    let g = x / k; // 1
    let mut m: i32 = -2;
    if c > 3 {
        m = 3;
    }
    let h = x / m; // -3 or 2
    let i = x / c; // between -7 and 7
    let mut v: i32 = 10;
    v /= 4; // 2
    let fl: f64 = 7.0;
    let o = fl / 2.0; // 3.5, in [3, 4]
    let r = 1;
}
