cmake_minimum_required(VERSION 3.25)
include("${CMAKE_CURRENT_LIST_DIR}/../cmake/DependencyCache.cmake")

if(DEFINED MANIFEST)
  include("${MANIFEST}")
  return()
endif()

execute_process(COMMAND mktemp -d /tmp/dependency-cache-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)
set(cache "${directory}/cache")
set(manifest "${directory}/dependencies.cmake")
file(MAKE_DIRECTORY "${directory}/source/tree")
file(WRITE "${directory}/source/tree/value.txt" "unchanged archive\n")
execute_process(COMMAND "${CMAKE_COMMAND}" -E tar cf "${directory}/source.tar" tree
  WORKING_DIRECTORY "${directory}/source" COMMAND_ERROR_IS_FATAL ANY)
file(SHA256 "${directory}/source.tar" archive_hash)
file(MAKE_DIRECTORY "${directory}/payload")
file(WRITE "${directory}/payload/payload.txt" "unchanged payload\n")
file(MD5 "${directory}/payload/payload.txt" payload_md5)
file(SIZE "${directory}/payload/payload.txt" payload_size)

function(write_manifest revision)
  set(wrong_size 0)
  if(ARGN)
    set(wrong_size 1)
  endif()
  math(EXPR manifest_size "${payload_size} + ${wrong_size}")
  file(WRITE "${directory}/source/header.hpp" "${revision}\n")
  file(SHA256 "${directory}/source/header.hpp" header_hash)
  file(WRITE "${manifest}"
    "pinned_dependency(header DOWNLOAD_NO_EXTRACT YES\n"
    "  URL file://${directory}/source/header.hpp URL_HASH SHA256=${header_hash})\n"
    "pinned_dependency(archive SOURCE_ONLY\n"
    "  URL file://${directory}/source.tar URL_HASH SHA256=${archive_hash})\n"
    "pinned_dependency(payload DOWNLOAD_NO_EXTRACT YES FILENAME payload.txt SIZE ${manifest_size}\n"
    "  URL file://${directory}/payload/payload.txt URL_HASH MD5=${payload_md5})\n")
  set(header_hash "${header_hash}" PARENT_SCOPE)
endfunction()

function(run_manifest mode output)
  execute_process(COMMAND "${CMAKE_COMMAND}" "-DMANIFEST=${manifest}" "-DDEPENDENCY_CACHE=${cache}"
    "-DDEPENDENCY_CACHE_MODE=${mode}" -DDEPENDENCY_DOWNLOAD_RETRY_DELAY=0 ${ARGN} -P "${CMAKE_CURRENT_FUNCTION_LIST_FILE}"
    RESULT_VARIABLE status OUTPUT_VARIABLE out ERROR_VARIABLE error)
  set(${output} "${status}|${out}${error}" PARENT_SCOPE)
endfunction()

write_manifest("first revision")
run_manifest(verify result)
if(result MATCHES "^0\\|")
  message(FATAL_ERROR "Absent cache was accepted")
endif()
run_manifest(populate result)
run_manifest(verify result)
if(NOT result MATCHES "^0\\|")
  message(FATAL_ERROR "Freshly populated cache was rejected: ${result}")
endif()
if(NOT EXISTS "${cache}/payload/payload.txt")
  message(FATAL_ERROR "MD5-pinned download did not use its declared filename")
endif()
file(READ "${cache}/payload/payload.txt" content)
if(NOT content STREQUAL "unchanged payload\n")
  message(FATAL_ERROR "MD5-pinned download changed the payload")
endif()

# A populated archive must not be re-extracted when another pin changes.
file(WRITE "${cache}/archive/preserve.txt" "unchanged\n")
dependency_cache_apply("${cache}" header TRUE "${header_hash}" "")
if(NOT FETCHCONTENT_SOURCE_DIR_HEADER STREQUAL "${cache}/header")
  message(FATAL_ERROR "Matching cache was not used")
endif()

write_manifest("second revision")
run_manifest(verify result)
if(result MATCHES "^0\\|")
  message(FATAL_ERROR "Changed pin accepted stale source")
endif()
run_manifest(declare result -DDEPENDENCY_OFFLINE=ON)
if(result MATCHES "^0\\|" OR NOT result MATCHES "Missing or outdated cached dependency: header")
  message(FATAL_ERROR "Offline declaration did not reject the stale pin: ${result}")
endif()
dependency_cache_apply("${cache}" header FALSE "${header_hash}" "")
if(DEFINED FETCHCONTENT_SOURCE_DIR_HEADER OR FETCHCONTENT_FULLY_DISCONNECTED)
  message(FATAL_ERROR "Stale cache override or offline mode survived online invalidation")
endif()

write_manifest("second revision" WRONG_SIZE)
run_manifest(verify result)
if(result MATCHES "^0\\|")
  message(FATAL_ERROR "Changed size accepted the cached payload")
endif()
run_manifest(populate result)
if(result MATCHES "^0\\|" OR NOT result MATCHES "size")
  message(FATAL_ERROR "Size mismatch was not rejected: ${result}")
endif()
write_manifest("second revision")
run_manifest(populate result)
run_manifest(verify result)
file(READ "${cache}/header/header.hpp" content)
if(NOT result MATCHES "^0\\|" OR NOT content STREQUAL "second revision\n" OR NOT EXISTS "${cache}/archive/preserve.txt")
  message(FATAL_ERROR "Cache refresh changed the wrong entries or retained stale source: ${result}")
endif()
file(WRITE "${cache}/header/.pinned" "completed\n")
run_manifest(verify result)
if(result MATCHES "^0\\|")
  message(FATAL_ERROR "Unverified completion marker was accepted")
endif()

find_program(python python3 REQUIRED)
set(flaky_payload "${directory}/flaky_payload.txt")
file(WRITE "${flaky_payload}" "complete download payload\n")
file(SHA256 "${flaky_payload}" flaky_sha256)
file(SIZE "${flaky_payload}" flaky_size)
set(flaky_driver "${directory}/flaky_server.py")
file(WRITE "${flaky_driver}" [=[
import http.server
import subprocess
import sys
import threading

payload = open(sys.argv[1], "rb").read()
count_path = sys.argv[2]
command = sys.argv[3:]
counts = {}

class Handler(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        counts[self.path] = counts.get(self.path, 0) + 1
        attempt = counts[self.path]
        with open(count_path, "a", encoding="ascii") as handle:
            handle.write(f"{self.path} {attempt}\n")
        if self.path == "/corrupt-once.bin" and attempt == 1:
            body = b"truncated\n"
            self.send_response(200)
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
        elif self.path == "/error-once.bin" and attempt == 1:
            body = b"busy\n"
            self.send_response(503)
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
        elif self.path == "/always-corrupt.bin":
            body = b"wrong\n"
            self.send_response(200)
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
        else:
            self.send_response(200)
            self.send_header("Content-Length", str(len(payload)))
            self.end_headers()
            self.wfile.write(payload)

    def log_message(self, format, *args):
        pass

server = http.server.HTTPServer(("127.0.0.1", 0), Handler)
port = server.server_address[1]
thread = threading.Thread(target=server.serve_forever, daemon=True)
thread.start()
try:
    expanded = [arg.replace("@URL@", f"http://127.0.0.1:{port}") for arg in command]
    completed = subprocess.run(expanded)
    sys.exit(completed.returncode)
finally:
    server.shutdown()
    server.server_close()
]=])

set(flaky_cache "${directory}/flaky-cache")
set(flaky_manifest "${directory}/flaky-ok.cmake")
file(WRITE "${flaky_manifest}"
  "pinned_dependency(flaky_hash DOWNLOAD_NO_EXTRACT YES FILENAME flaky_hash.txt SIZE ${flaky_size}\n"
  "  URL \"\${FLAKY_URL}/corrupt-once.bin\" URL_HASH SHA256=${flaky_sha256})\n"
  "pinned_dependency(flaky_status DOWNLOAD_NO_EXTRACT YES FILENAME flaky_status.txt SIZE ${flaky_size}\n"
  "  URL \"\${FLAKY_URL}/error-once.bin\" URL_HASH SHA256=${flaky_sha256})\n")
set(ok_counts "${directory}/ok-counts.txt")
execute_process(COMMAND "${python}" "${flaky_driver}" "${flaky_payload}" "${ok_counts}"
  "${CMAKE_COMMAND}" "-DMANIFEST=${flaky_manifest}" "-DDEPENDENCY_CACHE=${flaky_cache}"
  -DDEPENDENCY_CACHE_MODE=populate -DDEPENDENCY_DOWNLOAD_RETRY_DELAY=0 "-DFLAKY_URL=@URL@"
  -P "${CMAKE_CURRENT_LIST_FILE}"
  RESULT_VARIABLE status OUTPUT_VARIABLE out ERROR_VARIABLE error)
if(NOT status EQUAL 0)
  message(FATAL_ERROR "Flaky download did not recover on retry (exit ${status}): ${out}${error}")
endif()
file(READ "${flaky_cache}/flaky_hash/flaky_hash.txt" content)
if(NOT content STREQUAL "complete download payload\n")
  message(FATAL_ERROR "Retried hash-mismatch download wrote wrong payload")
endif()
file(READ "${flaky_cache}/flaky_status/flaky_status.txt" content)
if(NOT content STREQUAL "complete download payload\n")
  message(FATAL_ERROR "Retried HTTP-error download wrote wrong payload")
endif()
file(STRINGS "${ok_counts}" ok_lines)
if(NOT "/corrupt-once.bin 2" IN_LIST ok_lines OR NOT "/error-once.bin 2" IN_LIST ok_lines)
  message(FATAL_ERROR "Expected two attempts for each flaky download, got: ${ok_lines}")
endif()

set(fail_manifest "${directory}/flaky-fail.cmake")
file(WRITE "${fail_manifest}"
  "pinned_dependency(always_bad DOWNLOAD_NO_EXTRACT YES FILENAME always_bad.txt SIZE ${flaky_size}\n"
  "  URL \"\${FLAKY_URL}/always-corrupt.bin\" URL_HASH SHA256=${flaky_sha256})\n")
set(fail_counts "${directory}/fail-counts.txt")
execute_process(COMMAND "${python}" "${flaky_driver}" "${flaky_payload}" "${fail_counts}"
  "${CMAKE_COMMAND}" "-DMANIFEST=${fail_manifest}" "-DDEPENDENCY_CACHE=${flaky_cache}"
  -DDEPENDENCY_CACHE_MODE=populate -DDEPENDENCY_DOWNLOAD_RETRY_DELAY=0 "-DFLAKY_URL=@URL@"
  -P "${CMAKE_CURRENT_LIST_FILE}"
  RESULT_VARIABLE status OUTPUT_VARIABLE out ERROR_VARIABLE error)
set(fail_output "${out}${error}")
if(status EQUAL 0 OR NOT fail_output MATCHES "always_bad")
  message(FATAL_ERROR "Persistent hash mismatch did not fail naming the dependency (exit ${status}): ${fail_output}")
endif()
if(EXISTS "${flaky_cache}/always_bad/always_bad.txt")
  message(FATAL_ERROR "Partial file was left behind after failed retries")
endif()
file(STRINGS "${fail_counts}" fail_lines)
list(LENGTH fail_lines fail_attempt_count)
if(NOT fail_attempt_count EQUAL 3)
  message(FATAL_ERROR "Expected 3 bounded download attempts, got ${fail_attempt_count}: ${fail_lines}")
endif()

set(dependency_cache_script "${CMAKE_CURRENT_LIST_DIR}/../cmake/DependencyCache.cmake")
set(list_manifest "${directory}/list-manifest.cmake")
set(included_datasets "${directory}/included-datasets.cmake")
file(WRITE "${included_datasets}"
  "pinned_dependency(extra_data DOWNLOAD_NO_EXTRACT YES FILENAME extra.bin SIZE 42\n"
  "  URL https://example.invalid/extra.bin URL_HASH SHA256=${flaky_sha256})\n")
file(WRITE "${list_manifest}"
  "pinned_dependency(base_dep SOURCE_ONLY\n"
  "  URL https://example.invalid/base.tar.gz URL_HASH SHA256=${archive_hash})\n"
  "include(\"\${CMAKE_CURRENT_LIST_DIR}/included-datasets.cmake\")\n")

execute_process(COMMAND "${CMAKE_COMMAND}" "-DMANIFEST=${list_manifest}" -DDEPENDENCY_CACHE_MODE=list
  -P "${dependency_cache_script}"
  RESULT_VARIABLE status OUTPUT_VARIABLE listing ERROR_VARIABLE error)
if(NOT status EQUAL 0)
  message(FATAL_ERROR "Dependency listing failed (exit ${status}): ${listing}${error}")
endif()
if(NOT listing MATCHES "base_dep\\|https://example\\.invalid/base\\.tar\\.gz\\|SHA256=${archive_hash}\\|"
    OR NOT listing MATCHES "extra_data\\|https://example\\.invalid/extra\\.bin\\|SHA256=${flaky_sha256}\\|42\\|extra\\.bin\\|")
  message(FATAL_ERROR "Dependency listing missed resolved entries: ${listing}")
endif()

execute_process(COMMAND "${CMAKE_COMMAND}" "-DMANIFEST=${list_manifest}" -DDEPENDENCY_CACHE_MODE=key
  -P "${dependency_cache_script}"
  RESULT_VARIABLE status OUTPUT_VARIABLE key_before OUTPUT_STRIP_TRAILING_WHITESPACE ERROR_VARIABLE error)
if(NOT status EQUAL 0 OR NOT key_before MATCHES "^[0-9a-f]+$")
  message(FATAL_ERROR "Dependency key failed (exit ${status}): ${key_before}${error}")
endif()
string(SHA256 expected_key "${listing}")
if(NOT key_before STREQUAL expected_key)
  message(FATAL_ERROR "Dependency key ${key_before} did not match SHA256 of listing ${expected_key}")
endif()

file(APPEND "${included_datasets}"
  "pinned_dependency(second_data DOWNLOAD_NO_EXTRACT YES FILENAME second.bin SIZE 99\n"
  "  URL https://example.invalid/second.bin URL_HASH SHA256=${flaky_sha256})\n")
execute_process(COMMAND "${CMAKE_COMMAND}" "-DMANIFEST=${list_manifest}" -DDEPENDENCY_CACHE_MODE=key
  -P "${dependency_cache_script}"
  RESULT_VARIABLE status OUTPUT_VARIABLE key_after OUTPUT_STRIP_TRAILING_WHITESPACE ERROR_VARIABLE error)
if(NOT status EQUAL 0 OR key_after STREQUAL key_before)
  message(FATAL_ERROR "Adding a dataset in an included file did not change the dependency key: ${key_after}")
endif()

execute_process(COMMAND "${CMAKE_COMMAND}"
  "-DMANIFEST=${CMAKE_CURRENT_LIST_DIR}/../dependencies.cmake" -DDEPENDENCY_CACHE_MODE=list
  -P "${dependency_cache_script}"
  RESULT_VARIABLE status OUTPUT_VARIABLE real_listing ERROR_VARIABLE error)
if(NOT status EQUAL 0)
  message(FATAL_ERROR "Real dependency manifest listing failed (exit ${status}): ${real_listing}${error}")
endif()
if(NOT real_listing MATCHES "rocm_libraries\\|" OR NOT real_listing MATCHES "hecbench_data_text8\\|")
  message(FATAL_ERROR "Real dependency manifest listing missed included entries: ${real_listing}")
endif()

string(TOUPPER "${flaky_sha256}" upper_sha256)
set(upper_cache "${directory}/upper-cache")
set(upper_manifest "${directory}/upper-manifest.cmake")
file(WRITE "${upper_manifest}"
  "pinned_dependency(upper_hash DOWNLOAD_NO_EXTRACT YES FILENAME upper.txt SIZE ${flaky_size}\n"
  "  URL file://${flaky_payload} URL_HASH SHA256=${upper_sha256})\n")
execute_process(COMMAND "${CMAKE_COMMAND}" "-DMANIFEST=${upper_manifest}" "-DDEPENDENCY_CACHE=${upper_cache}"
  -DDEPENDENCY_CACHE_MODE=populate -DDEPENDENCY_DOWNLOAD_RETRY_DELAY=0 -P "${CMAKE_CURRENT_LIST_FILE}"
  RESULT_VARIABLE status OUTPUT_VARIABLE out ERROR_VARIABLE error)
if(NOT status EQUAL 0)
  message(FATAL_ERROR "Uppercase pinned hash failed to populate (exit ${status}): ${out}${error}")
endif()
execute_process(COMMAND "${CMAKE_COMMAND}" "-DMANIFEST=${upper_manifest}" "-DDEPENDENCY_CACHE=${upper_cache}"
  -DDEPENDENCY_CACHE_MODE=verify -P "${CMAKE_CURRENT_LIST_FILE}"
  RESULT_VARIABLE status OUTPUT_VARIABLE out ERROR_VARIABLE error)
if(NOT status EQUAL 0)
  message(FATAL_ERROR "Uppercase pinned hash failed to verify (exit ${status}): ${out}${error}")
endif()
execute_process(COMMAND "${CMAKE_COMMAND}" "-DMANIFEST=${upper_manifest}" -DDEPENDENCY_CACHE_MODE=list
  -P "${dependency_cache_script}"
  RESULT_VARIABLE status OUTPUT_VARIABLE upper_listing ERROR_VARIABLE error)
if(NOT status EQUAL 0 OR NOT upper_listing MATCHES "upper_hash\\|file://.*\\|SHA256=${upper_sha256}\\|${flaky_size}\\|upper\\.txt\\|FALSE")
  message(FATAL_ERROR "Uppercase pinned hash listing did not preserve manifest case (exit ${status}): ${upper_listing}${error}")
endif()

file(REMOVE_RECURSE "${directory}")
