trait Shape {
    fn area(&self) -> i32;
}

struct Square {
    side: i32,
}

impl Shape for Square {
    fn area(&self) -> i32 {
        self.side * self.side
    }
}

fn measure(s: impl Shape) -> i32 {
    s.area()
}

fn square(side: i32) -> impl Shape {
    Square { side: side }
}

fn main() {
    let a = measure(Square { side: 2 }); // 4
    let b = square(3).area(); // 9
}
