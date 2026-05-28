#!/bin/sh
echo "$JAVA_CODE" | base64 -d > /tmp/Main.java
cd /tmp
javac Main.java 2>/tmp/err.txt
if [ $? -ne 0 ]; then
	echo "COMPILATION_ERROR" >&2
	cat /tmp/err.txt >&2
	exit 2
fi
timeout 5 java -Xmx256m Main
