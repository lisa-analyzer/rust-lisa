use std::cmp;
use std::cmp::max;

mod m {
    pub fn max(a: i32, b: i32) -> i32 {
        100
    }
}

fn main() {
    // calls to functions outside the crate, modeled by libraries
    let a = std::cmp::max(1, 2); // 2
    let b = max(1, 2); // std::cmp::max, not m::max: 2
    let c = cmp::max(1, 2); // 2
    let d = ::std::cmp::min(1, 2); // 1
    let e = i32::abs(-3); // 3

    // a call to a function outside the crate that is not modeled: an unknown
    // value
    let s = String::from("a");

    // constants outside the crate, modeled by a library or unknown values
    let f = i32::MAX; // 2147483647
    let g = std::f64::consts::PI;

    // a function of the crate
    let h = m::max(1, 2); // 100
}
