package com.quantbit.desktop

import java.nio.file.Path

object LocalDataDirectory {
    val identityFile: Path = Path.of(System.getProperty("user.home"), ".quantbit", "identity-v1.bin")
    val vaultDirectory: Path = Path.of(System.getProperty("user.home"), ".quantbit", "vault")
}
