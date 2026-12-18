pub mod circle;

pub struct Rect {
	pub w : i32,
	pub h : i32
}

pub fn area(side : i32) -> i32 {
	side * side
}
