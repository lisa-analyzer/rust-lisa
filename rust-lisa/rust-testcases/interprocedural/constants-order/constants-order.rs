// constants and statics read constants declared after them

// in the same module
const C: i32 = D * 2;
const D: i32 = E + 1;
const E: i32 = 4;

// in an impl block
struct S {
    n: i32,
}

impl S {
    const K: i32 = LIMIT * 10;
}

const LIMIT: i32 = E - 1;

// in modules, reading a module declared after them and their parent
mod a {
    pub const P: i32 = super::b::Q + 1;
    pub const R: i32 = super::C + 1;
}

mod b {
    pub const Q: i32 = super::E * 3;
}

// a struct, and a static
struct Point {
    x: i32,
    y: i32,
}

const ORIGIN: Point = Point { x: OFFSET, y: 0 };
static SUM: i32 = C + a::P;
const OFFSET: i32 = E + 2;

fn main() {
    let c = C; // 10
    let d = D; // 5
    let k = S::K; // 30
    let p = a::P; // 13
    let r = a::R; // 11
    let x = ORIGIN.x; // 6
    let s = SUM; // 23
}
