package com.example.advanced;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Spy：包装真实对象，部分方法真实调用，部分 Mock
 */
public class SpyTest {

    @Test
    void shouldSpyOnRealList() {
        // Spy 包装真实 ArrayList
        List<String> spyList = spy(new ArrayList<>());

        // 真实调用：实际添加到列表
        spyList.add("one");
        spyList.add("two");

        assertThat(spyList).hasSize(2);

        // Mock 特定方法
        when(spyList.size()).thenReturn(100);

        // 现在 size() 返回 Mock 值，但其他方法仍真实工作
        assertThat(spyList.size()).isEqualTo(100); // Mock 值
        assertThat(spyList.get(0)).isEqualTo("one"); // 真实值

        // 验证交互
        verify(spyList).add("one");
        verify(spyList).add("two");
    }

    @Test
    void shouldSpyOnConcreteClass() {
        // 注意：Spy 对 final 方法、静态方法有限制
        Calculator calculator = spy(new Calculator());

        // 真实调用
        assertThat(calculator.add(2, 3)).isEqualTo(5);

        // Mock 特定方法
        when(calculator.multiply(anyInt(), anyInt())).thenReturn(100);

        assertThat(calculator.multiply(2, 3)).isEqualTo(100);
        assertThat(calculator.add(2, 3)).isEqualTo(5);
    }

    static class Calculator {
        int add(int a, int b) { return a + b; }
        int multiply(int a, int b) { return a * b; }
    }

}
