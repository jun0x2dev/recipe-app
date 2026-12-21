import { forwardRef } from 'react';
import { StyleSheet, Text, View } from 'react-native';

import { Recipe } from '../types/recipe';

/**
 * - 이미지로 공유할 때 찍는 카드다. 받는 사람의 화면 모드와 무관하게 밝은 색으로 고정한다.
 */
export const RecipeShareCard = forwardRef<View, { recipe: Recipe }>(function RecipeShareCard({ recipe }, ref) {
  return (
    <View ref={ref} collapsable={false} style={styles.card}>
      <View style={styles.head}>
        <Text style={styles.title}>{recipe.title}</Text>
        <Text style={styles.time}>{recipe.cookingTimeMinutes}분</Text>
      </View>
      {recipe.ingredients.length > 0 ? (
        <View style={styles.ingredients}>
          {recipe.ingredients.map((ingredient, index) => (
            <Text key={index} style={styles.ingredient}>
              {ingredient}
            </Text>
          ))}
        </View>
      ) : null}
      {recipe.steps.map((step, index) => (
        <View key={index} style={styles.step}>
          <Text style={styles.number}>{index + 1}</Text>
          <Text style={styles.stepText}>{step}</Text>
        </View>
      ))}
      <Text style={styles.footer}>Recipe App</Text>
    </View>
  );
});

const styles = StyleSheet.create({
  card: { backgroundColor: '#FFFFFF', gap: 14, padding: 20, width: 360 },
  head: { backgroundColor: '#343D46', borderRadius: 20, gap: 6, padding: 22 },
  title: { color: '#FFFFFF', fontSize: 26, fontWeight: '800' },
  time: { color: '#C9CF4B', fontSize: 15, fontWeight: '700' },
  ingredients: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  ingredient: { backgroundColor: '#ECF0F4', borderRadius: 14, color: '#343D46', fontSize: 14, paddingHorizontal: 12, paddingVertical: 7 },
  step: { flexDirection: 'row', gap: 12 },
  number: { color: '#343D46', fontSize: 16, fontWeight: '800', width: 18 },
  stepText: { color: '#343D46', flex: 1, fontSize: 15, lineHeight: 22 },
  footer: { color: '#838A90', fontSize: 12, marginTop: 4, textAlign: 'center' },
});
