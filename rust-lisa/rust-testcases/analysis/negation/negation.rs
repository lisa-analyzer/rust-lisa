// the unary minus on numbers, and on references to them (Rust implements Neg
// for &i32, yielding an i32)

use std::process;

fn main() {
    let k = process::id() as i32;
    let mut v = 1;
    if k > 0 {
        v = 5;
    }
    let a = -v; // -1 or -5
    let r = &v;
    let b = -r; // -1 or -5
    let y: i64 = 7;
    let c = -y; // -7
    let d = -(-3); // 3
    let e = -2.5; // -2.5
    let f = 1; // 1
}
