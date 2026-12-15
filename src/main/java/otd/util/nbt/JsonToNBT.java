/*
 * Copyright (C) 2021 shadow
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package otd.util.nbt;

import java.util.*;

import otd.nms.NBTWrapper;

/**
 * JSON → NBT 解析器 —— 替代 item-nbt-api 的 NBT.parseNBT。
 * 使用递归下降解析器将 Minecraft JSON NBT 字符串转为 NBTWrapper。
 */
public class JsonToNBT {

	@SuppressWarnings("serial")
	public static class NBTException extends Exception {
		public NBTException(String message) {
			super(message);
		}
	}

	public static Object getTagFromJson(String jsonString) throws NBTException {
		jsonString = jsonString.trim();
		if (!jsonString.startsWith("{")) {
			throw new NBTException("Invalid tag encountered, expected '{' as first char.");
		}
		try {
			return parseCompound(new JsonReader(jsonString));
		} catch (RuntimeException e) {
			throw new NBTException(e.getMessage());
		}
	}

	/** 递归解析 JSON NBT 字符串为 NBTWrapper */
	private static NBTWrapper parseCompound(JsonReader reader) {
		NBTWrapper compound = new NBTWrapper();
		reader.expect('{');
		while (reader.peek() != '}') {
			if (reader.peek() == ',') {
				reader.skip();
			}
			String key = reader.readString();
			reader.expect(':');
			Object value = parseValue(reader);
			compound.getData().put(key, value);
			if (reader.peek() == ',') {
				reader.skip();
			}
		}
		reader.expect('}');
		return compound;
	}

	/** 解析值：字符串/整数/浮点数/复合对象/列表 */
	private static Object parseValue(JsonReader reader) {
		char c = reader.peek();
		if (c == '"') {
			return reader.readString();
		} else if (c == '{') {
			return parseCompound(reader);
		} else if (c == '[') {
			return parseList(reader);
		} else {
			return reader.readRaw();
		}
	}

	/** 解析列表 */
	private static Object parseList(JsonReader reader) {
		reader.expect('[');
		List<Object> list = new ArrayList<>();
		while (reader.peek() != ']') {
			if (reader.peek() == ',') {
				reader.skip();
			}
			list.add(parseValue(reader));
			if (reader.peek() == ',') {
				reader.skip();
			}
		}
		reader.expect(']');
		return list;
	}

	/** 简易 JSON 读取器 */
	private static class JsonReader {
		private final String s;
		private int pos = 0;

		JsonReader(String s) {
			this.s = s;
		}

		char peek() {
			while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
				pos++;
			}
			return pos < s.length() ? s.charAt(pos) : '\0';
		}

		void expect(char c) {
			char actual = peek();
			if (actual != c) {
				throw new RuntimeException("Expected '" + c + "' but got '" + actual + "' at pos " + pos);
			}
			pos++;
		}

		void skip() {
			pos++;
		}

		String readString() {
			expect('"');
			int start = pos;
			while (pos < s.length() && s.charAt(pos) != '"') {
				pos++;
			}
			String result = s.substring(start, pos);
			pos++; // skip closing "
			return result;
		}

		String readRaw() {
			int start = pos;
			while (pos < s.length() && s.charAt(pos) != ',' && s.charAt(pos) != '}' && s.charAt(pos) != ']') {
				pos++;
			}
			String raw = s.substring(start, pos).trim();
			// 尝试解析为整数或浮点数
			try {
				return String.valueOf(Integer.parseInt(raw));
			} catch (NumberFormatException e) {
				try {
					return String.valueOf(Double.parseDouble(raw));
				} catch (NumberFormatException e2) {
					return raw;
				}
			}
		}
	}
}