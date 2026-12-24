package com.estebancoloradogonzalez.sonus.core.data.edit

import java.io.IOException

/** There is no room for the copies that saving needs. */
class StorageFullException : IOException("Not enough space for the copies of the file")
