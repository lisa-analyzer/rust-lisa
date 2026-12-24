// operators on references: Rust implements the arithmetic, bitwise and logical
// operators for the references to the numbers and to the booleans, and
// compares two references by the values they refer to

use std::process;

// with the modular analysis, the value of r is unknown
fn inc(r: &i32) -> i32 {
    r + 1
}

fn main() {
    let k = process::id() as i32;
    let mut v = 1;
    if k > 0 {
        v = 5;
    }
    let r = &v;
    let a = r + 1; // 2 or 6
    let b = 1 + r; // 2 or 6
    let c = r * 2; // 2 or 10
    let d = &v - &v; // 0, but intervals subtract two independent values
    let e = r << 1; // 2 or 10

    // comparisons of references, refining the values they refer to
    let mut f = 0;
    if r < &3 {
        f = 1;
    } else {
        f = 2;
    }
    let g = f; // 1 or 2
    let w = 2;
    let s = &w;
    let mut h = 0;
    if s < &3 {
        h = 1;
    } else {
        h = 2;
    }
    let i = h; // 1

    // not of booleans and of integers, also through references
    let t = true;
    let bt = &t;
    let j = !bt; // false
    let l = !(5 as u8); // 250
    let m = !(5 as i32); // -6
    let n = !&(5 as u8); // 250

    // an integer literal without a suffix has the type inferred for it (here
    // u8, the declared one)
    let x: u8 = 5;
    let o = !x; // 250

    // a string literal is a &str, compared as it is
    let st = "abc";
    let p = st == "abc";
    let q = 1; // 1
}
