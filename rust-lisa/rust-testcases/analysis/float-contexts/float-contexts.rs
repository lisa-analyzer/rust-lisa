// a floating point literal without a suffix also has the type of the array
// elements, of the struct field and of the returned value, and it is the
// nearest value of its type (16777217 is an f64, while the nearest f32 is
// 16777216)

struct P {
    x: f32,
    y: f64,
}

const C: f32 = 16777217.0;

fn single() -> f32 {
    16777217.0
}

fn early(c: bool) -> f64 {
    if c {
        return 16777217.0;
    }
    0.5
}

fn main() {
    let a: [f32; 2] = [16777217.0, 2.5];
    let a0 = a[0]; // 16777216
    let b = [16777217.0f32, 16777217.0];
    let b1 = b[1]; // 16777216, an f32 as the other element
    let p = P { x: 16777217.0, y: 16777217.0 };
    let px = p.x; // 16777216
    let py = p.y; // 16777217
    let h = single(); // 16777216
    let e = early(true); // 16777217, or 0.5 with false
    let k = C; // 16777216
    let t: f32 = 16777217.0;
    let mut w = 0;
    if t == 16777216.0 {
        w = 1;
    }
    let mut u = 0;
    if py == 16777216.0 {
        u = 1;
    }
    let i = 16777217.0 as i32; // 16777217, as the literal is an f64
    let j = t as i32; // 16777216
    let s = 16777217.0; // 16777217, or 16777216 if it is an f32
    let r = 1;
}
