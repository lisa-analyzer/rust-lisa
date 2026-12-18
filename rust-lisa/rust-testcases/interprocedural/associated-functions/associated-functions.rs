trait Shape {
	fn unit() -> Self;
	fn side(&self) -> i32;
}

struct Square {
	side : i32
}

struct Circle {
	radius : i32
}

impl Square {
	fn new(side : i32) -> Self {
		Self { side : side }
	}

	fn double(side : i32) -> Square {
		Self::new(side * 2)
	}

	fn area(&self) -> i32 {
		self.side * self.side
	}
}

impl Circle {
	fn new(radius : i32) -> Circle {
		Circle { radius : radius }
	}
}

impl Shape for Square {
	fn unit() -> Square {
		Square::new(1)
	}

	fn side(&self) -> i32 {
		self.side
	}
}

fn main() {
	let s = Square::new(3);
	let a = s.side; // 3
	let b = s.area(); // 9
	let c = Circle::new(7);
	let d = c.radius; // 7
	let e = Square::double(5);
	let f = e.side(); // 10
	let u = Square::unit();
	let g = u.side; // 1
}
