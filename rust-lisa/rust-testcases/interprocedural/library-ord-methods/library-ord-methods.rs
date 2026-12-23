// the max and min methods of Ord on the integers (e.g., a.max(b))

use std::process;

fn pick(k: i32) -> i32 {
    let mut v = 1;
    if k > 0 {
        v = 5;
    }
    v
}

fn main() {
    let v = pick(process::id() as i32); // 1 or 5
    let a = v.max(3); // 3 or 5
    let b = v.min(3); // 1 or 3
    let c = i32::max(v, 4); // 4 or 5
    let d = 7.max(v); // 7
    let e = v.max(2).min(4); // 2 or 4
    let x: u8 = 200;
    let f = x.min(100); // 100
}
