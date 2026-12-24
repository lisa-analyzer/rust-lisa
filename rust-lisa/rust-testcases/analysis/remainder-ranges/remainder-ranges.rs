// the remainder by a range of integer divisors is the one by each of them, and
// a divisor above the dividend keeps it

use std::process;

fn main() {
    let c = process::id() as i32;
    let mut k = 1;
    if c > 0 {
        k = 5;
    }
    let a = 7 % k; // 0 or 2, between 0 and 3 with k from 1 to 5
    let mut n = -1;
    if c > 0 {
        n = -5;
    }
    let b = -7 % n; // 0 or -2, between -3 and 0 with n from -5 to -1
    let mut x = 3;
    if c > 0 {
        x = 5;
    }
    let mut d = 10;
    if c > 0 {
        d = 20;
    }
    let e = x % d; // 3 or 5
    let mut g = 0.5;
    if c > 0 {
        g = 1.5;
    }
    let h = g % 2.0; // 0.5 or 1.5
    let mut l = 0;
    if c > 0 {
        l = 10000;
    }
    let mut m = 1;
    if c > 0 {
        m = 5000;
    }
    let o = l % m; // 0, between 0 and 4999 with too many divisors
    let mut f = 0;
    if a <= 3 {
        f = 1;
    }
    let r = 1;
}
