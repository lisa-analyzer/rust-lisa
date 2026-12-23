// methods of the integers called through references to them, that Rust
// dereferences automatically (e.g., r.abs(), with r: &i32)

use std::process;

struct P {
    v: i32,
}

fn pick(k: i32) -> i32 {
    let mut v = -1;
    if k > 0 {
        v = -5;
    }
    v
}

fn magnitude(r: &i32) -> i32 {
    r.abs()
}

fn main() {
    let w = pick(process::id() as i32); // -1 or -5
    let r = &w;
    let a = r.abs(); // 1 or 5
    let b = r.pow(2); // 1 or 25
    let rr = &r;
    let c = rr.abs(); // 1 or 5
    let d = magnitude(&w); // 1 or 5

    let mut m = -4;
    let rm = &mut m;
    let e = rm.abs(); // 4

    let p = P { v: -6 };
    let f = (&p.v).abs(); // 6

    // a reference to a temporary holding a negative literal
    let t: &i32 = &-8;
    let h = t.abs(); // 8

    // the max of &i32, yielding one of the two references
    let z = -3;
    let s = &z;
    let g = *r.max(s); // -1 or -3
}
