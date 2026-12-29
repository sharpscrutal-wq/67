cmake_minimum_required(VERSION 3.22)
project(rbxexec CXX)

add_library(injector SHARED injector.cpp jni_bridge.cpp)
target_link_libraries(injector log)

add_library(payload SHARED payload.cpp)
target_link_libraries(payload log dl)
set_target_properties(payload PROPERTIES PREFIX "lib" OUTPUT_NAME "payload")
