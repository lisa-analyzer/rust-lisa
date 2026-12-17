struct Point {
    x: i32,
    y: i32,
}

fn main() {
    // let
    let (a, b) = (1, 2);
    let ((c, _), d) = ((3, 4), 5);
    let Point { x, y: e } = Point { x: 6, y: 7 };

    // if let
    let t = (8, 9);
    let mut f = 0;
    if let (g, 9) = t {
        f = g;
    }
    let mut h = 0;
    if let (_, 0) = t {
        h = 1;
    } else {
        h = 2;
    }

    // while let
    let mut i = 0;
    while let 0...4 = i {
        i = i + 1;
    }

    // for
    let v = [1, 2, 3];
    let mut s = 0;
    for (j, k) in v.iter().enumerate() {
        s = k;
    }
}
