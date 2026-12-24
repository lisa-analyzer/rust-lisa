// an array of values that can be copied, or might be, is copied, and not
// moved, by a let and by a for loop over it, so that its elements are still
// known

#[derive(Clone, Copy)]
struct P {
    x: i32,
}

fn main() {
    let w = [1, 2, 3];
    let mut s = 0;
    for e in w {
        s = s + e;
    }
    let a = w[0]; // 1
    let b = w[2]; // 3
    let v = w;
    let c = v[1] + w[1]; // 4
    let ps = [P { x: 5 }, P { x: 6 }];
    let _qs = ps;
    let d = ps[0].x; // 5
    // the type of the elements is not known, and they might be copied
    let x = 7;
    let xs = [x, 8];
    let ys = xs;
    let f = xs[0] + ys[1]; // 15
    let r = 1;
}
