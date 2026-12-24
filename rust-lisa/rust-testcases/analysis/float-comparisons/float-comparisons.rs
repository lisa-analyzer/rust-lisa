// a strict comparison of floating point values holds also for the values
// between its bound and the next integer (e.g., 0.25 > 0.0), while the one of
// integers does not (e.g., 0 < i < 1 never holds)

use std::process;

fn main() {
    let c = process::id() as f64 / 4.0;
    let mut t = 0;
    if c > 0.0 {
        if c < 1.0 {
            // e.g., c = 0.25
            t = 1;
        }
    }
    let mut u = 0;
    if 0.0 < c {
        if 1.0 > c {
            u = 1;
        }
    }
    let mut v = 0;
    if c <= 0.0 {
        v = -1;
    } else {
        // c > 0.0
        if c < 1.0 {
            v = 1;
        }
    }
    let mut x: f64 = 0.0;
    let mut m: f64 = 0.0;
    while x < 1.0 {
        // x is 0.0, 0.25, 0.5 or 0.75
        m = x;
        x = x + 0.25;
    }
    let i = process::id() as i32;
    let mut w = 0;
    if i > 0 {
        if i < 1 {
            w = -1;
        } else {
            w = 2;
        }
    }
    let r = 1;
}
