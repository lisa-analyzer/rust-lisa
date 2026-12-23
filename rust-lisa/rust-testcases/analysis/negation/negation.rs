// the unary minus on numbers, on references to them (Rust implements Neg
// for &i32, yielding an i32), and on structs implementing Neg

use std::ops::Neg;
use std::process;

struct P {
    v: i32,
}

impl Neg for P {
    // an associated type, that is not modeled: Self::Output is any type
    type Output = P;

    fn neg(self) -> Self::Output {
        P { v: -self.v }
    }
}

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

    // the unary minus on a struct calls its neg, as operator overloading is
    // not modeled: an unknown value
    let p = P { v: 2 };
    let q = -p;
    let g = 1; // 1
}
