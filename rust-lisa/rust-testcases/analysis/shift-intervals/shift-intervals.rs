// the intervals of the shifts of integers: x >> k is rounded down (an
// arithmetic shift), the powers of two are exact also for amounts of 31 or
// more, and only the executions with non-negative amounts go on

use std::process;

fn main() {
    let c = process::id() as i32;
    let x: i32 = 5;
    let y: i32 = -5;
    let a = x >> 1; // 2
    let b = y >> 1; // -3
    let j = 7 >> 1; // 3
    let w: i64 = 1;
    let d = w << 40; // 1099511627776
    let e = d >> 35; // 32
    let mut z: i32 = 5;
    if c > 1 {
        z = 9;
    }
    let h = z >> 1; // 2 or 4
    let mut n: i32 = -9;
    if c > 2 {
        n = 6;
    }
    let i = n >> 2; // -3 or 1
    let mut k: i32 = -1;
    if c > 0 {
        k = 3;
    }
    // the shifts panic with k = -1
    let f = x >> k; // 0
    let g = x << k; // 40
    let r = 1;
}
