// the bitwise and, or and xor of ranges of integers, in two's complement

use std::process;

fn main() {
    let c = process::id() as i32;
    let mut a = 3;
    let mut b = 4;
    if c > 0 {
        a = 4;
        b = 3;
    }
    let o = a | b; // 7, between 3 and 7 with a and b from 3 to 4
    let mut t = 0;
    if o == 7 {
        t = 1;
    }
    let n = -2 & -3; // -4
    let mut p = -3;
    if c > 0 {
        p = -2;
    }
    let h = p & -3; // -3 or -4
    let mut u = 0;
    if h == -4 {
        u = 1;
    }
    let x = p ^ 5; // -8 or -5
    let q = c & 0xFF; // between 0 and 255
    let r = 1;
}
