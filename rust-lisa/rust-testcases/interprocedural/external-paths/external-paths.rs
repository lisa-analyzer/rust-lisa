use std::cmp;
use std::cmp::max;

mod m {
    pub fn max(a: i32, b: i32) -> i32 {
        100
    }
}

fn main() {
    // calls to functions outside the crate: unknown values
    let a = std::cmp::max(1, 2);
    let b = max(1, 2); // std::cmp::max, not m::max
    let c = cmp::max(1, 2);
    let d = ::std::cmp::min(1, 2);
    let e = i32::abs(-3);
    let s = String::from("a");

    // constants outside the crate: unknown values
    let f = i32::MAX;
    let g = std::f64::consts::PI;

    // a function of the crate
    let h = m::max(1, 2); // 100
}
