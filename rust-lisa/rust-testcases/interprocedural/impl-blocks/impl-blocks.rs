// items can use types declared after them
trait Shape {
	fn unit() -> Square;
	fn grow(&self, by : Size) -> Square;
}

fn make(n : i32) -> Square {
	Square { side : n, size : Size::Big }
}

impl Shape for Square {
	fn unit() -> Square {
		make(1)
	}

	fn grow(&self, by : Size) -> Square {
		make(self.side + 1)
	}
}

// impl blocks for enums
impl Size {
	fn code(&self) -> i32 {
		7
	}

	fn big() -> Size {
		Self::Big
	}
}

struct Square {
	side : i32,
	size : Size
}

enum Size {
	Small,
	Big
}

// a type whose name contains "for"
struct Platform {
	width : i32
}

impl Platform {
	fn new() -> Platform {
		Platform { width : 2 }
	}
}

fn main() {
	let s = Square::unit();
	let a = s.side; // 1
	let g = s.grow(Size::Small);
	let b = g.side; // 2
	let z = Size::big();
	let c = z.code(); // 7
	let p = Platform::new();
	let d = p.width; // 2
}
