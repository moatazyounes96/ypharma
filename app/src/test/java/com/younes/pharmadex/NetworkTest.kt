package com.younes.pharmadex

/**
 * Marks a test that talks to the network.
 *
 * These are excluded from the ordinary unit-test task, which has a fixed budget and no business
 * waiting on a socket, and run in their own step with their own budget so a network problem reads as
 * a network problem instead of a broken suite.
 */
interface NetworkTest
