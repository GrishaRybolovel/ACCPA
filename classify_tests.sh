#!/bin/bash

# Script to classify Stella test cases using the binary
# Usage: ./classify_tests.sh [directory]

BINARY="./target/stella"
RESULTS_DIR="test_results"

# Create main results directory
mkdir -p "$RESULTS_DIR"

# Function to classify a single file
classify_file() {
    local file="$1"
    local relative_path="$2"
    local base_dir="$3"
    
    # Extract week from path
    # Example: week-2/main/public/1.stella -> week-2
    # But if we're processing from within week-2, we need to get it from the base_dir
    local week=$(basename "$base_dir")
    local filename=$(basename "$relative_path")
    
    # Create week-specific directories (flat structure)
    local well_typed_dir="$RESULTS_DIR/$week/well-typed"
    local ill_typed_dir="$RESULTS_DIR/$week/ill-typed"
    
    mkdir -p "$well_typed_dir" "$ill_typed_dir"
    
    echo "Testing: $relative_path"
    
    # Try to typecheck with the binary
    # Check if output contains "well-typed" message
    if cat "$file" | "$BINARY" typecheck 2>&1 | grep -q "well-typed"; then
        echo "✅ WELL-TYPED: $relative_path"
        cp "$file" "$well_typed_dir/"
        echo "$relative_path" >> "$RESULTS_DIR/well-typed-list.txt"
    else
        echo "❌ ILL-TYPED: $relative_path"
        cp "$file" "$ill_typed_dir/"
        echo "$relative_path" >> "$RESULTS_DIR/ill-typed-list.txt"
    fi
}

# Function to process a directory
process_directory() {
    local dir="$1"
    local base_dir="$2"
    
    if [ ! -d "$dir" ]; then
        echo "Directory $dir does not exist"
        return 1
    fi
    
    echo "Processing directory: $dir"
    
    # Find all .stella files
    find "$dir" -name "*.stella" | while read -r file; do
        # Get relative path from base directory
        relative_path="${file#$base_dir/}"
        classify_file "$file" "$relative_path" "$base_dir"
    done
}

# Main execution
if [ $# -eq 0 ]; then
    echo "Usage: $0 <directory>"
    echo "Example: $0 tests/new-tests/week-2"
    echo "Example: $0 tests/new-tests (to process all weeks)"
    exit 1
fi

TARGET_DIR="$1"

if [ ! -d "$TARGET_DIR" ]; then
    echo "Error: Directory '$TARGET_DIR' does not exist"
    exit 1
fi

echo "Starting classification of Stella test cases..."
echo "Binary: $BINARY"
echo "Target directory: $TARGET_DIR"
echo "Results will be saved to: $RESULTS_DIR"
echo ""

# Clear previous results
rm -f "$RESULTS_DIR"/*.txt

# Process the directory
process_directory "$TARGET_DIR" "$TARGET_DIR"

echo ""
echo "Classification complete!"
echo "Results saved to: $RESULTS_DIR"
echo ""
echo "Directory structure:"
echo "test_results/"
echo "├── week-2/"
echo "│   ├── well-typed/"
echo "│   └── ill-typed/"
echo "├── week-3/"
echo "│   ├── well-typed/"
echo "│   └── ill-typed/"
echo "├── week-5/"
echo "│   ├── well-typed/"
echo "│   └── ill-typed/"
echo "└── ..."
echo ""

echo "Summary:"
if [ -f "$RESULTS_DIR/well-typed-list.txt" ]; then
    well_typed_count=$(wc -l < "$RESULTS_DIR/well-typed-list.txt")
    echo "Well-typed: $well_typed_count files"
else
    echo "Well-typed: 0 files"
fi

if [ -f "$RESULTS_DIR/ill-typed-list.txt" ]; then
    ill_typed_count=$(wc -l < "$RESULTS_DIR/ill-typed-list.txt")
    echo "Ill-typed: $ill_typed_count files"
else
    echo "Ill-typed: 0 files"
fi

echo ""
echo "Week breakdown:"
for week_dir in "$RESULTS_DIR"/week-*; do
    if [ -d "$week_dir" ]; then
        week_name=$(basename "$week_dir")
        week_well=$(find "$week_dir/well-typed" -name "*.stella" 2>/dev/null | wc -l)
        week_ill=$(find "$week_dir/ill-typed" -name "*.stella" 2>/dev/null | wc -l)
        echo "$week_name: $week_well well-typed, $week_ill ill-typed"
    fi
done
