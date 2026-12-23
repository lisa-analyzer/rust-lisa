trait Shape {
    fn area(&self) -> i32;
}

struct Square {
    side: i32,
}

struct Rect {
    w: i32,
    h: i32,
}

impl Shape for Square {
    fn area(&self) -> i32 {
        self.side * self.side
    }
}

impl Shape for Rect {
    fn area(&self) -> i32 {
        self.w * self.h
    }
}

struct Holder<'a> {
    shape: &'a dyn Shape,
}

fn measure(s: &dyn Shape) -> i32 {
    s.area()
}

fn measure_old(s: &Shape) -> i32 {
    s.area()
}

fn main() {
    let q = Square { side: 2 };
    let r = Rect { w: 2, h: 5 };
    let a = measure(&q); // 4
    let b = measure(&r); // 10
    let c = measure_old(&q); // 4
    let h = Holder { shape: &r };
    let d = h.shape.area(); // 10
    let t: &(dyn Shape + Send) = &q;
    let e = t.area(); // 4
    let dyn = 1; // an identifier in Rust 2015
}
