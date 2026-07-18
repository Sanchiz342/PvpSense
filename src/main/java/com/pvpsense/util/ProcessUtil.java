package com.pvpsense.util;

import java.util.List;
import java.util.Locale;

/**
 * OS process inspection via ProcessHandle (stdlib, no native code).
 */
public final class ProcessUtil {

	private ProcessUtil() {
	}

	/** True if any running process command path contains one of the given lowercase names. */
	public static boolean isAnyRunning(List<String> names) {
		return ProcessHandle.allProcesses().anyMatch(process -> {
			String command = process.info().command().orElse("").toLowerCase(Locale.ROOT);
			if (command.isEmpty()) return false;
			for (String name : names) {
				if (command.contains(name)) return true;
			}
			return false;
		});
	}
}
