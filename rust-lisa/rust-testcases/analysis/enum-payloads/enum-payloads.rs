// a literal without a suffix in the payload of an enum variant has the declared
// type of the payload

enum Shape {
    Circle(f32),
    Rect { w: f32, h: u8 },
}

fn main() {
    let c = Shape::Circle(16777217.0);
    let d = Shape::Rect { w: 16777217.0, h: 5 };
    let mut f = 0.0;
    if let Shape::Circle(v) = c {
        f = v; // 16777216, the nearest f32
    }
    let mut k = 0.0;
    let mut g = 0;
    if let Shape::Rect { w, h } = d {
        k = w; // 16777216
        g = !h; // 250, as h is a u8
    }
    let r = 1;
}
