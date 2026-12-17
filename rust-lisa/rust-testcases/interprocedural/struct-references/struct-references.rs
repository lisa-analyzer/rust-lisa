struct Point {
	x : i32,
	y : i32
}

impl Point {
	fn move_up(&mut self) {
		self.y = 20;
	}
}

fn move_right(p : &mut Point) {
	p.x = 10;
}

fn main() {
	let mut a = Point { x: 1, y: 2 };
	move_right(&mut a);
	a.move_up();
	let b = a.x; // 10
	let c = a.y; // 20
}
