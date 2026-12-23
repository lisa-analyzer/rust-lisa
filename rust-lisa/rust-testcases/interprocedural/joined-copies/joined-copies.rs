// values copied after a branch, where they are one of two values

use std::process;

struct P {
    v: i32,
    w: i32,
}

enum Color {
    Red,
    Blue,
}

fn get(p: P) -> i32 {
    p.v
}

fn copies(k: i32) -> i32 {
    // a struct
    let mut p = P { v: 1, w: 5 };
    if k > 0 {
        p = P { v: 3, w: 5 };
    }
    let q = p;
    let a = q.v; // 1 or 3
    let b = q.w; // 5

    // a tuple
    let mut t = (1, 2);
    if k > 0 {
        t = (4, 2);
    }
    let u = t;
    let c = u.0; // 1 or 4

    // an enum
    let mut e = Color::Red;
    if k > 0 {
        e = Color::Blue;
    }
    let g = e;
    let mut r = 0;
    match g {
        Color::Red => r = 1,
        Color::Blue => r = 2,
    }
    let d = r; // 1 or 2

    // a struct passed by value
    let mut s = P { v: 1, w: 5 };
    if k > 0 {
        s = P { v: 3, w: 5 };
    }
    get(s) // 1 or 3
}

fn main() {
    let x = copies(process::id() as i32); // 1 or 3
}
