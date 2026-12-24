// the remainders of the divisions have the sign of the dividend, and a
// division of integers by zero makes the program panic

use std::process;

fn main() {
    let c = process::id() as i32;
    let x: i32 = 7;
    let y: i32 = -7;
    let a = x % 2; // 1
    let b = y % 2; // -1
    let d = x % -2; // 1
    let e = 1 % 10; // 1
    let u = 7 as u8;
    let l = u % 4; // 3
    let mut t: i32 = 9;
    if c > 1 {
        t = 11;
    }
    let g = t % 4; // 1 or 3
    let mut w: i32 = -11;
    if c > 4 {
        w = -9;
    }
    let h = w % 4; // -3 or -1
    let mut n: i32 = -9;
    if c > 2 {
        n = 6;
    }
    let f = n % 4; // -1 or 2
    let mut k: i32 = 0;
    if c > 0 {
        k = 5;
    }
    // the remainder panics with k = 0
    let i = x % k; // 2
    let j = x % c; // between 0 and 7
    let mut v: i32 = 10;
    v %= 4; // 2
    let fl: f64 = 7.5;
    let o = fl % 2.0; // 1.5
    let r = 1;
}
