struct Q {
    x: i32,
    y: i32,
}

struct P {
    q: Q,
    n: i32,
}

struct R<'a> {
    r: &'a mut i32,
}

fn main() {
    // a tuple copied out of a tuple: the copy and the tuple are distinct
    let mut t = (1, (2, 3));
    let mut w = t.1;
    w.0 = 9;
    t.1 .1 = 7;
    let a = w.0; // 9
    let b = w.1; // 3
    let c = t.1 .0; // 2

    // a struct moved out of a struct
    let p = P { q: Q { x: 4, y: 5 }, n: 6 };
    let q = p.q;
    let d = q.x; // 4

    // an array copied out of an array
    let m = [[1, 2], [3, 4]];
    let row = m[1];
    let e = row[0]; // 3

    // a tuple bound by a pattern
    let (h, z) = t;
    let f = z.1; // 7

    // a reference moved out of a struct: it aliases x
    let mut x = 1;
    let s = R { r: &mut x };
    let r = s.r;
    *r = 8;
    let g = x; // 8
}
