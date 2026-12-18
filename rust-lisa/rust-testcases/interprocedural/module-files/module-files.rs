mod shapes;

use shapes::circle::*;

fn main() {
	let a = shapes::area(3); // 9
	let b = shapes::circle::diameter(4); // 8
	let c = diameter(5); // 10
	let r = shapes::Rect { w : 2, h : 5 };
	let d = r.w * r.h; // 10
}
