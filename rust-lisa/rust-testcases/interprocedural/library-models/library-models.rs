// calls to functions and methods outside the crate that are modeled by
// libraries (see src/main/resources/rust-libraries)

use std::cmp;
use std::cmp::min;
use std::process;

fn pick(k: i32) -> i32 {
    let mut v = 1;
    if k > 0 {
        v = 5;
    }
    v
}

fn magnitude(p: i32) -> i32 {
    p.abs()
}

mod bounds {
    use std::cmp::*;

    pub fn clamp(x: i32) -> i32 {
        min(max(x, 0), 10)
    }
}

fn main() {
    let v = pick(process::id() as i32); // 1 or 5
    let a = cmp::max(v, 3); // 3 or 5
    let b = min(v, 3); // 1 or 3
    let c = std::cmp::max(4, 4); // 4
    let m = bounds::clamp(v * 3); // 3 or 10

    let mut w = -3;
    if v > 2 {
        w = 2;
    }
    let d = w.abs(); // 3 or 2
    let e = i32::abs(-7); // 7
    let f = magnitude(-4); // 4

    let g = w.pow(2); // 9 or 4
    let h = w.pow(0); // 1
    let i = 2_i64.pow(10); // 1024
    let j = u8::pow(2, 3); // 8
    let k = w.pow(v as u32); // -3 or 32, but the exponent is not a constant

    // a method that is not modeled (sqrt of f64): an unknown value
    let x: f64 = 2.25;
    let l = x.sqrt();
}
