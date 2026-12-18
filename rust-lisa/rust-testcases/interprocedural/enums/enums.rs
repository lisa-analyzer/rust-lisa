#[derive(Clone, Copy)]
enum Color {
	Red,
	Green,
	Blue
}

enum Shape {
	Circle(i32),
	Rect(i32, i32),
	Named { w : i32, h : i32 }
}

impl Color {
	fn blue() -> Color {
		Self::Blue
	}

	fn code(&self) -> i32 {
		let mut r = 0;
		match self {
			Color::Red => {
				r = 1;
			}
			Color::Green => {
				r = 2;
			}
			Color::Blue => {
				r = 3;
			}
		}
		r
	}
}

fn area(s : Shape) -> i32 {
	let mut r = 0;
	match s {
		Shape::Circle(x) => {
			r = x * x * 3;
		}
		Shape::Rect(w, h) => {
			r = w * h;
		}
		Shape::Named { w, h } => {
			r = w + h;
		}
	}
	r
}

// the arm matching the variant of the value is taken
fn main() {
	let c = Color::Green;
	let a = c.code(); // 2
	let b = Color::blue().code(); // 3
	let d = area(Shape::Rect(2, 5)); // 10
	let e = area(Shape::Circle(2)); // 12
	let f = area(Shape::Named { w : 3, h : 4 }); // 7
	let mut g = 0;
	if let Shape::Rect(x, y) = Shape::Rect(6, 7) {
		g = x + y; // 13
	}
	let mut h = 0;
	let s = Shape::Circle(5);
	if let Shape::Rect(x, y) = s {
		h = 1; // unreachable
	} else {
		h = 2;
	}
	let mut i = 0;
	match c {
		Color::Blue => {
			i = 1;
		}
		_ => {
			i = 4;
		}
	}
}
