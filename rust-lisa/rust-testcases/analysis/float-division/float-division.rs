// a division of floating point values by zero does not panic: it is an
// infinity, or NaN (as the remainder by zero, or of an infinity), and the
// program goes on

use std::process;

fn main() {
    let c = process::id() as i32;
    let x: f64 = 7.0;
    let z: f64 = 0.0;
    let a = x / z; // infinity
    let b = z / z; // NaN
    let d = x / (0 as f64); // infinity
    let e = x % z; // NaN
    let mut k: f64 = 0.0;
    if c > 0 {
        k = 5.0;
    }
    let i = x / k; // infinity or 1.4
    let j = x / 2.0; // 3.5
    let l = x % 2.0; // 1.0
    let mut y: f64 = 1.0;
    let mut n = 0;
    while n < c {
        // infinity after 1024 iterations
        y = y * 2.0;
        n = n + 1;
    }
    let f = y / 2.0; // at least 0.5
    let g = y % 2.0; // NaN with y infinity, 0.0 or 1.0 otherwise
    let h = y / y; // NaN with y infinity, 1.0 otherwise
    let mut t = 0;
    if e > 0.0 {
        t = 1;
    } else {
        // NaN > 0.0 is false
        t = 2;
    }
    let r = 1;
}
